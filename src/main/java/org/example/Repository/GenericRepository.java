package org.example.Repository;


import org.hibernate.Session;

import java.util.List;

public class GenericRepository <T>{
    private final Class<T> clazz;

    public GenericRepository(Class<T> clazz){
        this.clazz = clazz;
    }

    public List<T> getAll (Session session){
        return session.createQuery("FROM "+clazz.getSimpleName(),clazz).list();
    }

    public void save(Session session, T entity){
        session.persist(entity);
    }

    public T findById(Session session, long id){
        return session.get(clazz,id);
    }

    public List<T> getWithPage(Session session, int page, int size){
        return session.createQuery("FROM "+clazz.getSimpleName(),clazz).setFirstResult((page -1)*size).setMaxResults(size).getResultList();
    }
}
